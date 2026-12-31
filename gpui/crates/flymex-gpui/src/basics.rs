use std::rc::Rc;

use gpui_kit::{
    App, ClickEvent, Div, FontWeight, Hsla, IntoElement, ParentElement, SharedString, Styled,
    Window, base::Button, div, prelude::FluentBuilder, px,
};

use crate::{glyph::FlymeGlyph, theme::FlymeLook, touch::Touch};

/// What a touch does. The first argument makes `cx.listener` fit.
pub(crate) type Click = Rc<dyn Fn(&ClickEvent, &mut Window, &mut App)>;
/// What follows a new value.
pub(crate) type Change<T> = Rc<dyn Fn(&T, &mut Window, &mut App)>;

/// What follows when a slider is let go, or a wheel has turned.
pub(crate) type Done = Rc<dyn Fn(&mut Window, &mut App)>;

/// Lets an app refine the outer box of a component like any element.
macro_rules! styled {
    ($($name:ident),*) => {$(
        impl gpui_kit::Styled for $name {
            fn style(&mut self) -> &mut gpui_kit::StyleRefinement { &mut self.style }
        }
    )*};
}
/// Lets children be added with `child` and `children`.
macro_rules! parent {
    ($($name:ident),*) => {$(
        impl gpui_kit::ParentElement for $name {
            fn extend(&mut self, elements: impl IntoIterator<Item = gpui_kit::AnyElement>) {
                self.children.extend(elements);
            }
        }
    )*};
}
pub(crate) use {parent, styled};

pub(crate) fn text(words: impl Into<SharedString>, ink: Hsla, size: f32, line: f32) -> Div {
    div()
        .text_color(ink)
        .text_size(px(size))
        .line_height(px(line))
        .font_weight(FontWeight::NORMAL)
        .child(words.into())
}

/// The weight of titles and buttons.
pub(crate) fn medium(words: impl Into<SharedString>, ink: Hsla, size: f32, line: f32) -> Div {
    text(words, ink, size, line).font_weight(FontWeight::MEDIUM)
}

/// An icon to touch, in an area of its own: a little smaller and paler while held.
#[allow(clippy::too_many_arguments)]
pub(crate) fn icon_button(
    touch: &Touch,
    button: Button,
    glyph: &FlymeGlyph,
    size: f32,
    ink: Hsla,
    look: &FlymeLook,
    window: &mut Window,
    cx: &mut App,
) -> Button {
    let hold = touch.hold(window, cx);
    touch
        .wire(button, true, false, cx)
        .track_focus(&touch.focus)
        .relative()
        .child(touch.ring(8.0, -2.0, look.colors.accent))
        .child(glyph.show(size * (1.0 - 0.05 * hold), ink.opacity(1.0 - 0.4 * hold)))
}

/// Words to touch, which answer like an icon. `pad` is the room around them that can be touched.
#[allow(clippy::too_many_arguments)]
pub(crate) fn text_button(
    id: impl Into<gpui_kit::ElementId>,
    words: SharedString,
    ink: Hsla,
    (size, line): (f32, f32),
    pad: gpui_kit::Edges<gpui_kit::Pixels>,
    enabled: bool,
    look: &FlymeLook,
    on: Option<Click>,
    window: &mut Window,
    cx: &mut App,
) -> Button {
    let id = id.into();
    let touch = Touch::new(&id, window, cx);
    let hold = touch.hold(window, cx);
    touch
        .wire(Button::new(id), enabled, false, cx)
        .track_focus(&touch.focus)
        .disabled(!enabled)
        .accessibility_label(words.clone())
        .flex_none()
        .relative()
        .pt(pad.top)
        .pb(pad.bottom)
        .pl(pad.left)
        .pr(pad.right)
        .when_some(on, |b, on| {
            b.on_click(move |event, window, cx| on(event, window, cx))
        })
        .child(touch.ring(6.0, -4.0, look.colors.accent))
        .child(shrinking(hold, move |s| {
            medium(
                words.clone(),
                ink.opacity(1.0 - 0.4 * hold),
                size * s,
                line * s,
            )
            .whitespace_nowrap()
        }))
}

/// Keeps its place while what `draw` makes is a little smaller. GPUI has no layer that could be scaled as a whole.
pub(crate) fn shrinking<E: IntoElement>(hold: f32, draw: impl Fn(f32) -> E) -> Div {
    let still = hold <= 0.001;
    div()
        .relative()
        .flex()
        .items_center()
        .justify_center()
        .child(if still {
            draw(1.0).into_any_element()
        } else {
            div().invisible().child(draw(1.0)).into_any_element()
        })
        .when(!still, |el| {
            el.child(
                div()
                    .absolute()
                    .inset_0()
                    .flex()
                    .items_center()
                    .justify_center()
                    .child(draw(1.0 - 0.05 * hold)),
            )
        })
}
