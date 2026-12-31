//! What unfolds, and the code that is typed on a pad.

use std::{cell::Cell, rc::Rc};

use gpui_kit::{
    AnyElement, App, ClickEvent, ElementId, FontWeight, InteractiveElement, IntoElement,
    MouseButton, ParentElement, Pixels, RenderOnce, Role, SharedString, StatefulInteractiveElement,
    StyleRefinement, Styled, StyledText, TextRun, Window,
    base::{A11yDisabledExt as _, Button, StyledExt as _, TestSupportExt as _},
    canvas, div, point,
    prelude::FluentBuilder,
    px,
};

use crate::{
    anim::{How, Motion, bezier, follow, lerp, ms, now, sine_in_out, sub, sub_n},
    basics::{Change, medium, parent, shrinking, styled, text},
    controls::{row, row_words},
    glyph::{drawing, icons, paint_disc},
    theme::FlymeTheme,
    touch::{Touch, ring, shows_focus},
};

/// Tells how large what it lies in is.
fn sized(cell: Rc<Cell<gpui_kit::Size<Pixels>>>) -> impl IntoElement {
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

fn size_of(id: ElementId, window: &mut Window, cx: &mut App) -> Rc<Cell<gpui_kit::Size<Pixels>>> {
    window
        .use_keyed_state(id, cx, |_, _| Rc::<Cell<gpui_kit::Size<Pixels>>>::default())
        .read(cx)
        .clone()
}

/// ExpandLayout below a row of a list: a click lets its children out from under it and back again, and the arrow turns with it.
#[derive(IntoElement)]
pub struct FlymeFold {
    id: ElementId,
    title: SharedString,
    summary: Option<SharedString>,
    open: bool,
    on_change: Option<Change<bool>>,
    children: Vec<AnyElement>,
}

parent!(FlymeFold);

impl FlymeFold {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>, open: bool) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            summary: None,
            open,
            on_change: None,
            children: Vec::new(),
        }
    }

    pub fn summary(mut self, summary: impl Into<SharedString>) -> Self {
        self.summary = Some(summary.into());
        self
    }

    pub fn on_change(mut self, on: impl Fn(&bool, &mut Window, &mut App) + 'static) -> Self {
        self.on_change = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeFold {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let open = self.open;
        let how = |_| {
            if open {
                How::Curve(ms(400), bezier(0.2, 0.0, 0.2, 1.0))
            } else {
                How::Curve(ms(350), bezier(0.4, 0.0, 0.4, 1.0))
            }
        };
        let there = follow(
            sub(&self.id, "open"),
            if open { 1.0 } else { 0.0 },
            how,
            window,
            cx,
        );
        let size = size_of(sub(&self.id, "size"), window, cx);
        let arrow = icons::unfold()
            .turned(24.0, look.tones.strong, 180.0 * there)
            .into_any_element();
        let words = row_words(self.title.clone(), self.summary, true, &look).into_any_element();
        let on = self.on_change;
        let click = Rc::new(move |_: &ClickEvent, window: &mut Window, cx: &mut App| {
            if let Some(on) = &on {
                on(&!open, window, cx);
            }
        });
        let head = row(
            sub(&self.id, "row"),
            self.title,
            true,
            Some(click),
            &look,
            [words, arrow],
            window,
            cx,
        );
        let content = (there > 0.0).then(|| {
            div()
                .w_full()
                .when(there < 1.0, |el| {
                    el.h(size.get().height * there).overflow_hidden()
                })
                .child(
                    div()
                        .relative()
                        .w_full()
                        .child(sized(size.clone()))
                        .children(self.children),
                )
        });
        div()
            .id(self.id)
            .role(Role::Group)
            .aria_expanded(open)
            .w_full()
            .child(head)
            .children(content)
    }
}

/// FoldableTextView: a text of more than so many lines ends early, with a word that says so. A click opens it, another one
/// closes it.
#[derive(IntoElement)]
pub struct FlymeFoldText {
    id: ElementId,
    text: SharedString,
    lines: usize,
    size: f32,
    line: f32,
    style: StyleRefinement,
}

styled!(FlymeFoldText, FlymeCodeInput);

impl FlymeFoldText {
    pub fn new(id: impl Into<ElementId>, text: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            text: text.into(),
            lines: 5,
            size: 17.0,
            line: 26.0,
            style: StyleRefinement::default(),
        }
    }

    pub fn lines(mut self, lines: usize) -> Self {
        self.lines = lines.max(1);
        self
    }

    /// The size of the letters and the height of a line.
    pub fn sized(mut self, size: f32, line: f32) -> Self {
        self.size = size;
        self.line = line;
        self
    }
}

/// What [`FlymeFoldText`] has found out for one width.
#[derive(Clone, Default, PartialEq)]
struct Cut {
    text: SharedString,
    width: Pixels,
    lines: usize,
    whole: usize,
    /// How much of the text stands before the word at the end, or nothing where all of it fits.
    short: Option<SharedString>,
}

impl RenderOnce for FlymeFoldText {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (c, more) = (look.colors, look.texts.unfold.clone());
        let mut font = window.text_style().font();
        font.weight = FontWeight::MEDIUM;
        let run = |len: usize, color| TextRun {
            len,
            font: font.clone(),
            color,
            background_color: None,
            underline: None,
            strikethrough: None,
        };
        let size = size_of(sub(&self.id, "size"), window, cx);
        let width = size.get().width;
        let state = window.use_keyed_state(sub(&self.id, "cut"), cx, |_, _| Cut::default());
        let end = format!("… {more}");
        let old = state.read(cx).clone();
        let known = old.text == self.text && old.width == width && old.lines == self.lines;
        let cut = if known || width <= px(0.0) {
            old
        } else {
            let count = |words: &str| -> usize {
                window
                    .text_system()
                    .shape_text(
                        words.to_string().into(),
                        px(self.size),
                        &[run(words.len(), c.primary_text)],
                        Some(width),
                        None,
                    )
                    .map_or(1, |lines| {
                        lines
                            .iter()
                            .map(|line| line.wrap_boundaries().len() + 1)
                            .sum()
                    })
            };
            let whole = count(&self.text);
            let short = (whole > self.lines).then(|| {
                // As much of the text as fits together with the word at the end
                let ends: Vec<usize> = self.text.char_indices().map(|(at, _)| at).collect();
                let (mut low, mut high) = (0, ends.len() - 1);
                while low < high {
                    let at = (low + high).div_ceil(2);
                    if count(&format!("{}{end}", self.text[..ends[at]].trim_end())) <= self.lines {
                        low = at;
                    } else {
                        high = at - 1;
                    }
                }
                SharedString::from(self.text[..ends[low]].trim_end().to_string())
            });
            let cut = Cut {
                text: self.text.clone(),
                width,
                lines: self.lines,
                whole,
                short,
            };
            state.update(cx, |state, _| *state = cut.clone());
            cut
        };
        // Another text starts folded again
        let open =
            window.use_keyed_state(sub(&self.id, "open"), cx, |_, _| (self.text.clone(), false));
        if open.read(cx).0 != self.text {
            open.update(cx, |open, _| *open = (self.text.clone(), false));
        }
        let shown = open.read(cx).1;
        let grown = follow(
            sub(&self.id, "grown"),
            if shown { 1.0 } else { 0.0 },
            |_| How::Curve(ms(250), sine_in_out()),
            window,
            cx,
        );
        let base = || {
            div()
                .relative()
                .w_full()
                .text_size(px(self.size))
                .line_height(px(self.line))
                .font_weight(FontWeight::MEDIUM)
                .text_color(c.primary_text)
        };
        let Some(short) = cut.short else {
            return base()
                .child(sized(size))
                .child(self.text)
                .refine_style(&self.style)
                .into_any_element();
        };
        let words: AnyElement = if grown > 0.0 {
            self.text.clone().into_any_element()
        } else {
            let start = short.len() + "… ".len();
            let words = format!("{short}{end}");
            StyledText::new(words)
                .with_runs(vec![run(start, c.primary_text), run(more.len(), c.accent)])
                .into_any_element()
        };
        let high = lerp(self.lines as f32, cut.whole as f32, grown) * self.line;
        let id = sub(&self.id, "text");
        let touch = Touch::new(&id, window, cx);
        touch
            .wire(base().id(id), true, false, cx)
            .role(Role::Button)
            .aria_label(self.text)
            .aria_expanded(shown)
            .track_focus(&touch.focus.clone().tab_stop(true))
            .cursor_pointer()
            .on_click(move |_, _, cx| {
                open.update(cx, |open, cx| {
                    open.1 = !open.1;
                    cx.notify();
                })
            })
            .child(sized(size))
            .child(div().w_full().h(px(high)).overflow_hidden().child(words))
            .child(touch.ring(6.0, 3.0, c.accent))
            .test_support()
            .refine_style(&self.style)
            .into_any_element()
    }
}

type Entered = Rc<dyn Fn(&SharedString, &mut Window, &mut App)>;

/// SystemLockView: a short code of digits, shown as discs that fill up. It brings its own pad, and a keyboard writes into it as
/// well. An error takes the place of the title and shakes. It should be gone before it can shake once more.
#[derive(IntoElement)]
pub struct FlymeCodeInput {
    id: ElementId,
    title: SharedString,
    value: SharedString,
    length: usize,
    error: Option<SharedString>,
    pad: bool,
    enabled: bool,
    style: StyleRefinement,
    on_change: Option<Entered>,
    on_full: Option<Entered>,
}

impl FlymeCodeInput {
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        value: impl Into<SharedString>,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            value: value.into(),
            length: 6,
            error: None,
            pad: true,
            enabled: true,
            style: StyleRefinement::default(),
            on_change: None,
            on_full: None,
        }
    }

    pub fn length(mut self, length: usize) -> Self {
        self.length = length;
        self
    }

    pub fn error(mut self, error: Option<impl Into<SharedString>>) -> Self {
        self.error = error.map(Into::into);
        self
    }

    /// Leaves out the pad, so that only a keyboard writes into it.
    pub fn no_pad(mut self) -> Self {
        self.pad = false;
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    pub fn on_change(
        mut self,
        on: impl Fn(&SharedString, &mut Window, &mut App) + 'static,
    ) -> Self {
        self.on_change = Some(Rc::new(on));
        self
    }

    /// Follows the last digit.
    pub fn on_full(mut self, on: impl Fn(&SharedString, &mut Window, &mut App) + 'static) -> Self {
        self.on_full = Some(Rc::new(on));
        self
    }
}

/// To one side and back, less far each time.
fn shake(time: f32) -> f32 {
    let frames = [
        (0.0, 0.0),
        (126.0, 7.6),
        (197.0, -4.4),
        (265.0, 2.8),
        (417.0, 0.0),
    ];
    let swing = bezier(0.37, 0.0, 0.63, 1.0);
    for pair in frames.windows(2) {
        let ((from, a), (to, b)) = (pair[0], pair[1]);
        if time < to {
            return lerp(a, b, swing.sample((time - from) / (to - from)));
        }
    }
    0.0
}

#[derive(Clone, Copy)]
enum Press {
    Digit(char),
    Delete,
    Clear,
}

type OnPress = Rc<dyn Fn(Press, &mut Window, &mut App)>;

fn pressed(value: &str, press: Press, length: usize) -> String {
    let mut value = value.to_string();
    match press {
        Press::Digit(c) if value.len() < length => value.push(c),
        Press::Digit(_) => {}
        Press::Delete => {
            value.pop();
        }
        Press::Clear => value.clear(),
    }
    value
}

impl RenderOnce for FlymeCodeInput {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (c, tones, enabled, length) = (look.colors, look.tones, self.enabled, self.length);
        let wrong = self.error.is_some();
        let shaking =
            window.use_keyed_state(sub(&self.id, "shake"), cx, |_, _| (false, Motion::at(0.0)));
        let (was, mut motion) = shaking.read(cx).clone();
        if wrong && !was {
            motion.snap(0.0);
            motion.go(
                417.0,
                How::Curve(ms(417), gpui_kit::base::Easing::Linear),
                now(cx),
            );
        }
        let off = shake(motion.sample(window, cx));
        shaking.update(cx, |state, _| *state = (wrong, motion));

        // Several keys may come before the next frame. There the app has answered, and what it gives counts.
        let typed = window
            .use_keyed_state(sub(&self.id, "typed"), cx, |_, _| {
                Rc::new(std::cell::RefCell::new(String::new()))
            })
            .read(cx)
            .clone();
        *typed.borrow_mut() = self.value.to_string();
        let (change, full) = (self.on_change, self.on_full);
        let enter = Rc::new(move |press: Press, window: &mut Window, cx: &mut App| {
            let next = pressed(&typed.borrow(), press, length);
            if next == *typed.borrow() {
                return;
            }
            *typed.borrow_mut() = next.clone();
            let done = next.len() == length;
            let next: SharedString = next.into();
            if let Some(change) = &change {
                change(&next, window, cx);
            }
            if done && let Some(full) = &full {
                full(&next, window, cx);
            }
        });
        let focus = window.use_keyed_state(sub(&self.id, "focus"), cx, |_, cx| cx.focus_handle());
        let focus = focus.read(cx).clone();
        let focused = shows_focus(&focus, window);
        let (filled, accent) = (self.value.len(), c.accent);
        let fade = if enabled { 1.0 } else { 0.4 };
        let (ink, empty) = (c.secondary_text.opacity(fade), tones.mark.opacity(fade));
        let discs = drawing(move |bounds, window, _| {
            for i in 0..length {
                let at = point(
                    bounds.left() + px((i as f32 + 0.5) * 20.0),
                    bounds.center().y,
                );
                paint_disc(at, 5.0, if i < filled { ink } else { empty }, window);
            }
            if focused {
                window.paint_quad(ring(
                    bounds.dilate(px(4.0)),
                    gpui_kit::Corners::all(px(10.0)),
                    accent,
                ));
            }
        });
        let keys = enter.clone();
        let title = self.title.clone();
        let field = div()
            .id(sub(&self.id, "code"))
            .role(Role::PasswordInput)
            .aria_label(self.title.clone())
            .aria_value(format!("{filled} / {length}"))
            .when(enabled, |el| {
                let hand = focus.clone();
                el.track_focus(&focus.clone().tab_stop(true))
                    .on_mouse_down(MouseButton::Left, move |_, window, cx| {
                        hand.focus(window, cx)
                    })
                    .on_key_down(move |event, window, cx| {
                        let key = event.keystroke.key.as_str();
                        let digit = key
                            .chars()
                            .next()
                            .filter(|c| key.len() == 1 && c.is_ascii_digit());
                        let press = match (key, digit) {
                            (_, Some(digit)) => Press::Digit(digit),
                            ("backspace", _) => Press::Delete,
                            ("delete", _) => Press::Clear,
                            _ => return,
                        };
                        if event.keystroke.modifiers.modified() {
                            return;
                        }
                        cx.stop_propagation();
                        keys(press, window, cx);
                    })
            })
            .py(px(14.0))
            .child(discs.w(px(20.0 * length as f32)).h(px(20.0)))
            .test_support()
            .a11y_disabled(!enabled);
        let pad = self.pad.then(|| {
            let mut rows = Vec::new();
            for (n, line) in ["123", "456", "789", " 0<"].into_iter().enumerate() {
                let mut cells = Vec::new();
                for key in line.chars() {
                    let cell = div().flex_1().flex().justify_center();
                    cells.push(match key {
                        ' ' => cell,
                        '<' => cell.child(delete(
                            &self.id,
                            enabled,
                            filled > 0,
                            enter.clone(),
                            window,
                            cx,
                        )),
                        digit => {
                            let id = sub_n(&self.id, "key", digit as usize - '0' as usize);
                            let touch = Touch::new(&id, window, cx);
                            let tone = touch.tone(&look, 36.0, window, cx);
                            let enter = enter.clone();
                            let ink = if enabled { c.primary_text } else { tones.hint };
                            cell.child(
                                touch
                                    .wire(Button::new(id), enabled, true, cx)
                                    .track_focus(&touch.focus)
                                    .disabled(!enabled)
                                    .accessibility_label(digit.to_string())
                                    .on_click(move |_, window, cx| {
                                        enter(Press::Digit(digit), window, cx)
                                    })
                                    .relative()
                                    .size(px(72.0))
                                    .rounded_full()
                                    .bg(tones.track)
                                    .child(tone)
                                    .child(touch.ring(36.0, 2.0, c.accent))
                                    .child(text(digit.to_string(), ink, 26.0, 34.0)),
                            )
                        }
                    });
                }
                rows.push(
                    div()
                        .id(n)
                        .w_full()
                        .h(px(115.0))
                        .flex()
                        .items_center()
                        .children(cells),
                );
            }
            div().w_full().max_w(px(324.0)).pt(px(21.0)).children(rows)
        });
        div()
            .id(self.id.clone())
            .role(Role::Group)
            .aria_label(title.clone())
            .w_full()
            .flex()
            .flex_col()
            .items_center()
            .child(
                medium(self.error.unwrap_or(title), c.primary_text, 20.0, 26.0)
                    .id(sub(&self.id, "title"))
                    .role(Role::Status)
                    .relative()
                    .left(px(off))
                    .px(px(24.0))
                    .text_center(),
            )
            .child(field)
            .children(pad)
            .refine_style(&self.style)
    }
}

/// The key that takes back a digit. When it is held down, it takes back all of them.
fn delete(
    id: &ElementId,
    enabled: bool,
    filled: bool,
    enter: OnPress,
    window: &mut Window,
    cx: &mut App,
) -> impl IntoElement + use<> {
    let look = FlymeTheme::look(window, cx);
    let id = sub(id, "delete");
    let touch = Touch::new(&id, window, cx);
    let hold = touch.hold(window, cx);
    let fade = 1.0 - 0.4 * hold;
    let ink = if enabled {
        look.colors.secondary_text
    } else {
        look.tones.hint
    };
    // Counts how often it went down or up, so that a wait knows whether it is still the same press
    let press = window
        .use_keyed_state(sub(&id, "press"), cx, |_, _| Rc::new(Cell::new(0usize)))
        .read(cx)
        .clone();
    let active = enabled && filled;
    if !active {
        // Nor does a wait go on that began before
        press.set(press.get() + 1);
    }
    let (down, up, clear) = (press.clone(), press, enter.clone());
    touch
        .wire(Button::new(id), active, false, cx)
        .track_focus(&touch.focus)
        .disabled(!active)
        .accessibility_label(look.texts.delete.clone())
        .on_click(move |_, window, cx| enter(Press::Delete, window, cx))
        .relative()
        .w(px(74.0))
        .h(px(56.0))
        .children(active.then(|| {
            div()
                .absolute()
                .inset_0()
                .on_mouse_down(MouseButton::Left, move |_, window, cx| {
                    let this = down.get() + 1;
                    down.set(this);
                    let (down, clear) = (down.clone(), clear.clone());
                    window
                        .spawn(cx, async move |cx| {
                            cx.background_executor().timer(ms(500)).await;
                            if down.get() == this {
                                cx.update(|window, cx| clear(Press::Clear, window, cx)).ok();
                            }
                        })
                        .detach();
                })
                .on_mouse_up(MouseButton::Left, {
                    let up = up.clone();
                    move |_, _, _| up.set(up.get() + 1)
                })
                .on_mouse_up_out(MouseButton::Left, move |_, _, _| up.set(up.get() + 1))
        }))
        .child(touch.ring(12.0, -2.0, look.colors.accent))
        .child(shrinking(hold, move |s| {
            div()
                .relative()
                .w(px(34.0 * s))
                .h(px(24.0 * s))
                .child(
                    icons::key_ground()
                        .show(24.0 * s, look.tones.track.opacity(fade))
                        .absolute()
                        .inset_0(),
                )
                .child(
                    icons::key_cross()
                        .show(24.0 * s, ink.opacity(fade))
                        .absolute()
                        .inset_0(),
                )
        }))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn keys_write_a_code_of_the_given_length() {
        assert_eq!(pressed("12", Press::Digit('3'), 4), "123");
        assert_eq!(pressed("1234", Press::Digit('5'), 4), "1234");
        assert_eq!(pressed("12", Press::Delete, 4), "1");
        assert_eq!(pressed("", Press::Delete, 4), "");
        assert_eq!(pressed("123", Press::Clear, 4), "");
    }

    #[test]
    fn the_shake_ends_where_it_began() {
        assert_eq!(shake(0.0), 0.0);
        assert!((shake(126.0) - 7.6).abs() < 0.01);
        assert!((shake(197.0) + 4.4).abs() < 0.01);
        assert_eq!(shake(417.0), 0.0);
    }
}
