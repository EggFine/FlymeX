use std::{f32::consts::PI, rc::Rc};

use gpui_kit::{
    App, AppContext as _, Bounds, ClickEvent, ElementId, Entity, Hsla, InteractiveElement,
    IntoElement, ParentElement, Pixels, Point, RenderOnce, Role, SharedString,
    StatefulInteractiveElement, StyleRefinement, Styled, Subscription, Window,
    accesskit::{Action, ActionData},
    base::{
        Radio, RadioGroup, StyledExt as _, TestSupportExt as _,
        input::{InputEvent, InputState},
    },
    div, fill, linear_color_stop, linear_gradient, point, px, size,
};

use crate::{
    FlymePanelInput, FlymePickerBar, FlymePickerWindow,
    anim::{lerp, sub, sub_n},
    basics::{Change, Click, medium, styled},
    glyph::{drawing, paint_disc, paint_hues, paint_ring},
    seek::{Key, slider_key},
    slide::{Hand, Slide, Step},
    theme::{FlymeTheme, argb, mix, to_argb},
    touch::{Touch, ring, shows_focus},
};

/// Hue in degrees, saturation and brightness from 0 to 1.
pub(crate) fn hsv(h: f32, s: f32, v: f32) -> Hsla {
    let part = |n: f32| {
        let k = (n + h / 60.0).rem_euclid(6.0);
        let x = v - v * s * k.min(4.0 - k).clamp(0.0, 1.0);
        (x * 255.0).round() as u32
    };
    argb(0xFF000000 | part(5.0) << 16 | part(3.0) << 8 | part(1.0))
}

/// What [`hsv`] was given. Grey has no hue and counts as red.
fn to_hsv(color: Hsla) -> (f32, f32, f32) {
    let argb = to_argb(color);
    let [r, g, b] = [16, 8, 0].map(|at| (argb >> at & 0xFF) as f32);
    let most = r.max(g).max(b);
    let span = most - r.min(g).min(b);
    if span == 0.0 {
        return (0.0, 0.0, most / 255.0);
    }
    let sixth = if most == r {
        (g - b) / span
    } else if most == g {
        2.0 + (b - r) / span
    } else {
        4.0 + (r - g) / span
    };
    ((sixth * 60.0).rem_euclid(360.0), span / most, most / 255.0)
}

/// `#RRGGBB` or `#AARRGGBB`, also without the `#`.
fn parse_code(text: &str) -> Option<Hsla> {
    let text = text.trim();
    let digits = text.strip_prefix('#').unwrap_or(text);
    if !matches!(digits.len(), 6 | 8) || !digits.bytes().all(|b| b.is_ascii_hexdigit()) {
        return None;
    }
    let code = u32::from_str_radix(digits, 16).ok()?;
    Some(argb(if digits.len() == 6 {
        code | 0xFF000000
    } else {
        code
    }))
}

fn code_of(color: Hsla) -> String {
    let code = to_argb(color);
    if code >> 24 == 0xFF {
        format!("#{:06X}", code & 0xFFFFFF)
    } else {
        format!("#{code:08X}")
    }
}

/// All hues, round to the first one, for a [`FlymeColorBar`].
pub struct FlymeHues;

impl FlymeHues {
    pub fn colors() -> Vec<Hsla> {
        (0..25)
            .map(|i| hsv((i * 15 % 360) as f32, 1.0, 1.0))
            .collect()
    }
}

/// The colours of ColorPickerPreference.
const SWATCHES: [u32; 10] = [
    0xFFFFFFFF, 0xFFFF5757, 0xFFFF833E, 0xFFFFF066, 0xFFF051E0, 0xFFABF137, 0xFF59E742, 0xFF50F0F2,
    0xFF26CBFF, 0xFFC13DFF,
];

/// The swatches lie on the card itself and work at a click. The last one opens the wheel for any other colour.
#[derive(IntoElement)]
pub struct FlymeColorItem {
    id: ElementId,
    title: SharedString,
    value: Option<Hsla>,
    default: Option<Hsla>,
    style: StyleRefinement,
    on_confirm: Option<Change<Hsla>>,
}

impl FlymeColorItem {
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        value: impl Into<Option<Hsla>>,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            value: value.into(),
            default: None,
            style: StyleRefinement::default(),
            on_confirm: None,
        }
    }

    /// Comes first among the swatches.
    pub fn default_value(mut self, color: Hsla) -> Self {
        self.default = Some(color);
        self
    }

    pub fn on_confirm(mut self, on: impl Fn(&Hsla, &mut Window, &mut App) + 'static) -> Self {
        self.on_confirm = Some(Rc::new(on));
        self
    }
}

styled!(FlymeColorItem, FlymeColorBar);

impl RenderOnce for FlymeColorItem {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let custom = window.use_keyed_state(sub(&self.id, "custom"), cx, |_, _| false);
        let mut swatches: Vec<u32> = Vec::new();
        for code in self.default.map(to_argb).into_iter().chain(SWATCHES) {
            if !swatches.contains(&code) {
                swatches.push(code);
            }
        }
        swatches.truncate(9);
        let value = self.value.map(to_argb);
        let rest = argb(if look.is_dark { 0x0FFFFFFF } else { 0x08000000 });
        let own = value.is_some_and(|value| !swatches.contains(&value));
        let mut dots: Vec<_> = (0..10)
            .map(|i| {
                let code = swatches.get(i).copied();
                let on = code.map_or(own, |code| value == Some(code));
                let id = sub_n(&self.id, "swatch", i);
                let touch = Touch::new(&id, window, cx);
                let line = if on { argb(0xFF1368FB) } else { rest };
                let picture = drawing(move |bounds, window, _| {
                    match code {
                        Some(code) => paint_disc(bounds.center(), 18.0, argb(code), window),
                        // The sweep of all hues, from the middle to the rim
                        None => paint_hues(bounds.center(), 9.0, 18.0, window),
                    }
                    paint_ring(bounds.center(), 21.0, 2.0, line, window);
                });
                let (confirm, custom) = (self.on_confirm.clone(), custom.clone());
                let act: Click = Rc::new(move |_, window, cx| match code {
                    Some(code) => {
                        if let Some(confirm) = &confirm {
                            confirm(&argb(code), window, cx);
                        }
                    }
                    None => custom.update(cx, |custom, cx| {
                        *custom = true;
                        cx.notify();
                    }),
                });
                let name = match code {
                    Some(code) => code_of(argb(code)).into(),
                    None => look.texts.custom_color.clone(),
                };
                let radio = Radio::new(id)
                    .track_focus(&touch.focus)
                    .checked(on)
                    .accessibility_label(name)
                    .relative()
                    .flex_none()
                    .size(px(44.0))
                    .child(picture.absolute().inset_0())
                    .child(touch.ring(22.0, 2.0, look.colors.accent));
                // The one with all hues can be opened again
                if on {
                    radio.on_click(move |e, window, cx| act(e, window, cx))
                } else {
                    radio.on_change(move |_, e, window, cx| act(e, window, cx))
                }
            })
            .collect();
        let second = dots.split_off(5);
        let row = |dots: Vec<Radio>| div().w_full().flex().justify_between().children(dots);
        let dismiss = custom.clone();
        div()
            .w_full()
            .p(px(16.0))
            .child(medium(
                self.title.clone(),
                look.colors.primary_text,
                17.0,
                22.0,
            ))
            .child(
                RadioGroup::new(sub(&self.id, "swatches"))
                    .w_full()
                    .pt(px(16.0))
                    .pb(px(4.0))
                    .flex()
                    .flex_col()
                    .gap(px(24.0))
                    .child(row(dots))
                    .child(row(second)),
            )
            .child({
                let window = FlymeColorWindow::new(
                    sub(&self.id, "window"),
                    self.title,
                    self.value.unwrap_or_else(|| argb(0xFFFFFFFF)),
                )
                .show(*custom.read(cx))
                .on_dismiss(move |_, _, cx| {
                    dismiss.update(cx, |custom, cx| {
                        *custom = false;
                        cx.notify();
                    })
                });
                match self.on_confirm {
                    Some(on) => window.on_confirm(move |color, window, cx| on(color, window, cx)),
                    None => window,
                }
            })
            .refine_style(&self.style)
    }
}

struct Wheel {
    hue: f32,
    saturation: f32,
    light: f32,
    code: Entity<InputState>,
    /// What the wheel itself has written into the field.
    wrote: SharedString,
    _typed: Subscription,
}

impl Wheel {
    fn color(&self) -> Hsla {
        hsv(self.hue, self.saturation, self.light)
    }
}

/// The wheel with the code of the colour below it. It starts anew each time it is shown.
#[derive(IntoElement)]
pub struct FlymeColorWindow {
    id: ElementId,
    title: SharedString,
    start: Hsla,
    show: bool,
    on_dismiss: Option<Click>,
    on_confirm: Option<Change<Hsla>>,
}

impl FlymeColorWindow {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>, start: Hsla) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            start,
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

    /// Follows after [`FlymeColorWindow::on_dismiss`].
    pub fn on_confirm(mut self, on: impl Fn(&Hsla, &mut Window, &mut App) + 'static) -> Self {
        self.on_confirm = Some(Rc::new(on));
        self
    }
}

/// Counts how often something was opened, so that its state can begin anew.
pub(crate) fn opened(id: &ElementId, show: bool, window: &mut Window, cx: &mut App) -> usize {
    let state = window.use_keyed_state(sub(id, "opened"), cx, |_, _| (false, 0usize));
    state.update(cx, |state, _| {
        if show && !state.0 {
            state.1 += 1;
        }
        state.0 = show;
        state.1
    })
}

impl RenderOnce for FlymeColorWindow {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let round = opened(&self.id, self.show, window, cx);
        let id = self.id.clone();
        let (title, start) = (self.title.clone(), self.start);
        let (dismiss, confirm) = (self.on_dismiss.clone(), self.on_confirm);
        let picker = FlymePickerWindow::new(self.id, self.title).show(self.show);
        let picker = match self.on_dismiss {
            Some(on) => picker.on_dismiss(move |e, window, cx| on(e, window, cx)),
            None => picker,
        };
        picker.content(move |window, cx| {
            let look = FlymeTheme::look(window, cx);
            let wheel = window.use_keyed_state(sub_n(&id, "wheel", round), cx, |window, cx| {
                let (hue, saturation, light) = to_hsv(start);
                let first: SharedString = code_of(hsv(hue, saturation, light)).into();
                let text = first.clone();
                let code = cx.new(|cx| InputState::new(window, cx).default_value(text));
                let typed = cx.subscribe(&code, |wheel: &mut Wheel, code, event, cx| {
                    if !matches!(event, InputEvent::Change) {
                        return;
                    }
                    let text = code.read(cx).value();
                    if text != wheel.wrote
                        && let Some(color) = parse_code(&text)
                    {
                        let (hue, saturation, light) = to_hsv(color);
                        if saturation > 0.0 && light > 0.0 {
                            wheel.hue = hue;
                        }
                        wheel.saturation = saturation;
                        wheel.light = light;
                    }
                    cx.notify();
                });
                Wheel {
                    hue,
                    saturation,
                    light,
                    code,
                    wrote: first,
                    _typed: typed,
                }
            });
            let (hue, saturation, light, code) = {
                let wheel = wheel.read(cx);
                (wheel.hue, wheel.saturation, wheel.light, wheel.code.clone())
            };
            let valid = parse_code(&code.read(cx).value()).is_some();
            let change = {
                let wheel = wheel.clone();
                Rc::new(
                    move |change: &dyn Fn(&mut Wheel), window: &mut Window, cx: &mut App| {
                        let (code, text) = wheel.update(cx, |wheel, cx| {
                            change(wheel);
                            wheel.wrote = code_of(wheel.color()).into();
                            cx.notify();
                            (wheel.code.clone(), wheel.wrote.clone())
                        });
                        code.update(cx, |code, cx| code.set_value(text, window, cx));
                    },
                )
            };
            let outline = look.colors.divider;
            let slide = Slide::new(sub(&id, "hue-slide"), window, cx);
            let focus =
                window.use_keyed_state(sub(&id, "hue-focus"), cx, |_, cx| cx.focus_handle());
            let focus = focus.read(cx).clone();
            let focused = shows_focus(&focus, window);
            let accent = look.colors.accent;
            let picture = drawing(move |bounds, window, _| {
                let middle = bounds.center();
                paint_hues(middle, 88.0, 40.0, window);
                paint_disc(middle, 45.0, hsv(hue, saturation, light), window);
                paint_ring(middle, 45.0, 1.0, outline, window);
                let turn = hue * PI / 180.0;
                let at = point(px(turn.cos() * 88.0), px(turn.sin() * 88.0));
                paint_ring(middle + at, 14.0, 4.0, argb(0xFFFFFFFF), window);
                if focused {
                    paint_ring(middle, 110.0, 2.0, accent, window);
                }
            });
            let (turn, hand_focus, keys) = (change.clone(), focus.clone(), change.clone());
            let ring = div()
                .id(sub(&id, "hue"))
                .role(Role::Slider)
                .aria_label(look.texts.hue.clone())
                .aria_numeric_value(hue as f64)
                .aria_min_numeric_value(0.0)
                .aria_max_numeric_value(359.0)
                .track_focus(&focus.tab_stop(true))
                .on_key_down(move |event, window, cx| {
                    let to = match slider_key(&event.keystroke.key) {
                        Some(Key::By(n)) => hue + n,
                        Some(Key::Page(n)) => hue + n * 15.0,
                        Some(Key::First) => 0.0,
                        Some(Key::Last) => 359.0,
                        None => return,
                    };
                    cx.stop_propagation();
                    keys(&|wheel| wheel.hue = to.rem_euclid(360.0), window, cx);
                })
                .relative()
                .flex_none()
                .size(px(216.0))
                .child(picture.absolute().inset_0())
                .child(slide.area(
                    0.0,
                    |at, w, h| ((at.x - w / 2.0).hypot(at.y - h / 2.0) - 88.0).abs() <= 20.0,
                    move |hand: Hand, window, cx| {
                        match hand.step {
                            Step::Start => hand_focus.focus(window, cx),
                            Step::Move => {}
                            Step::End => return,
                        }
                        let (x, y) = (hand.at.x - hand.width / 2.0, hand.at.y - hand.height / 2.0);
                        let to = (y.atan2(x) * 180.0 / PI).rem_euclid(360.0);
                        turn(&|wheel| wheel.hue = to, window, cx);
                    },
                ))
                .test_support();
            let (full, dim) = (change.clone(), change);
            let white = argb(0xFFFFFFFF);
            let bar = {
                let code = code.clone();
                FlymePickerBar::new(sub(&id, "bar"), title)
                    .enabled(valid)
                    .on_cancel({
                        let dismiss = dismiss.clone();
                        move |e, window, cx| {
                            if let Some(dismiss) = &dismiss {
                                dismiss(e, window, cx);
                            }
                        }
                    })
                    .on_confirm(move |e, window, cx| {
                        let Some(color) = parse_code(&code.read(cx).value()) else {
                            return;
                        };
                        if let Some(dismiss) = &dismiss {
                            dismiss(e, window, cx);
                        }
                        if let Some(confirm) = &confirm {
                            confirm(&color, window, cx);
                        }
                    })
            };
            div().size_full().flex().flex_col().child(bar).child(
                div()
                    .id(sub(&id, "scroll"))
                    .flex_1()
                    .min_h_0()
                    .overflow_y_scroll()
                    .px(px(20.0))
                    .pb(px(48.0))
                    .flex()
                    .flex_col()
                    .items_center()
                    .child(ring)
                    .child(
                        FlymeColorBar::new(
                            sub(&id, "saturation"),
                            look.texts.saturation.clone(),
                            saturation,
                            [white, hsv(hue, 1.0, 1.0)],
                        )
                        .flex_none()
                        .mt(px(24.0))
                        .on_change(move |to, window, cx| {
                            full(&|wheel| wheel.saturation = *to, window, cx)
                        }),
                    )
                    .child(
                        FlymeColorBar::new(
                            sub(&id, "brightness"),
                            look.texts.brightness.clone(),
                            1.0 - light,
                            [white, argb(0xFF000000)],
                        )
                        .falls_off()
                        .flex_none()
                        .mt(px(20.0))
                        .on_change(move |to, window, cx| {
                            dim(&|wheel| wheel.light = 1.0 - to, window, cx)
                        }),
                    )
                    .child(
                        FlymePanelInput::new(&code)
                            .label(look.texts.color_code.clone())
                            .error(
                                (!valid).then(|| (look.texts.invalid_color_code)(&code_of(start))),
                            )
                            .flex_none()
                            .mt(px(32.0)),
                    ),
            )
        })
    }
}

/// The solid ends of a bar.
const CAP: f32 = 0.06;

/// A bar of colours with a ring on the chosen one. The value runs from 0 to 1.
#[derive(IntoElement)]
pub struct FlymeColorBar {
    id: ElementId,
    name: SharedString,
    value: f32,
    colors: Vec<Hsla>,
    falls: bool,
    style: StyleRefinement,
    on_change: Option<Change<f32>>,
    on_finish: Option<Rc<dyn Fn(&mut Window, &mut App)>>,
}

impl FlymeColorBar {
    pub fn new(
        id: impl Into<ElementId>,
        name: impl Into<SharedString>,
        value: f32,
        colors: impl IntoIterator<Item = Hsla>,
    ) -> Self {
        Self {
            id: id.into(),
            name: name.into(),
            value,
            colors: colors.into_iter().collect(),
            falls: false,
            style: StyleRefinement::default(),
            on_change: None,
            on_finish: None,
        }
    }

    /// It starts with the most of what its name says.
    pub fn falls_off(mut self) -> Self {
        self.falls = true;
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
}

/// The colours from end to end. A gradient of GPUI has two stops, so each step is painted by itself.
fn paint_colors(bounds: Bounds<Pixels>, colors: &[Hsla], window: &mut Window) {
    let round = bounds.size.height / 2.0;
    let (Some(first), Some(last)) = (colors.first(), colors.last()) else {
        return;
    };
    let wide = f32::from(bounds.size.width);
    let x = |part: f32| bounds.left() + px(wide * part);
    // The ends are round and of one colour. They reach to where the first and the last step begin.
    let half = |left: bool, ink: Hsla, window: &mut Window| {
        let long = px(wide * CAP).max(round);
        let at = if left {
            bounds.left()
        } else {
            bounds.right() - long
        };
        let r = |on: bool| if on { round } else { px(0.0) };
        window.paint_quad(
            fill(
                Bounds::new(point(at, bounds.top()), size(long, bounds.size.height)),
                ink,
            )
            .corner_radii(gpui_kit::Corners {
                top_left: r(left),
                bottom_left: r(left),
                top_right: r(!left),
                bottom_right: r(!left),
            }),
        );
    };
    half(true, *first, window);
    half(false, *last, window);
    let steps = colors.len().saturating_sub(1).max(1);
    let from = f32::from(px(wide * CAP).max(round)) / wide;
    for (i, pair) in colors.windows(2).enumerate() {
        let (a, b) = (
            lerp(CAP, 1.0 - CAP, i as f32 / steps as f32),
            lerp(CAP, 1.0 - CAP, (i + 1) as f32 / steps as f32),
        );
        // What would lie on the round ends is left out
        let (a2, b2) = (a.max(from), b.min(1.0 - from));
        if b2 <= a2 {
            continue;
        }
        let ink = |at: f32| mix(pair[0], pair[1], (at - a) / (b - a));
        let area = Bounds::from_corners(
            point(x(a2), bounds.top()),
            point(x(b2) + px(0.5), bounds.bottom()),
        );
        let paint = linear_gradient(
            90.0,
            linear_color_stop(ink(a2), 0.0),
            linear_color_stop(ink(b2), 1.0),
        );
        window.paint_quad(fill(area, paint));
    }
}

impl RenderOnce for FlymeColorBar {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (value, falls) = (self.value.clamp(0.0, 1.0), self.falls);
        let amount = if falls { 1.0 - value } else { value };
        let slide = Slide::new(sub(&self.id, "slide"), window, cx);
        let focus = window.use_keyed_state(sub(&self.id, "focus"), cx, |_, cx| cx.focus_handle());
        let focus = focus.read(cx).clone();
        let focused = shows_focus(&focus, window);
        let (outline, accent, colors) = (look.colors.divider, look.colors.accent, self.colors);
        let picture = drawing(move |bounds, window, _| {
            paint_colors(bounds, &colors, window);
            let high = f32::from(bounds.size.height);
            let along = f32::from(bounds.size.width) * (CAP + (1.0 - 2.0 * CAP) * value);
            let at: Point<Pixels> = point(bounds.left() + px(along), bounds.center().y);
            paint_ring(at, 14.0, 4.0, argb(0xFFFFFFFF), window);
            paint_ring(at, 16.0, 1.0, outline, window);
            paint_ring(at, 12.0, 1.0, outline, window);
            window.paint_quad(ring_of(
                bounds.dilate(px(-0.5)),
                high / 2.0 - 0.5,
                1.0,
                outline,
            ));
            if focused {
                window.paint_quad(ring(
                    bounds.dilate(px(3.0)),
                    gpui_kit::Corners::all(px(high / 2.0 + 3.0)),
                    accent,
                ));
            }
        });
        let (change, finish) = (self.on_change, self.on_finish);
        let tell = {
            let (change, finish) = (change.clone(), finish.clone());
            Rc::new(move |to: f32, window: &mut Window, cx: &mut App| {
                if let Some(change) = &change {
                    change(&to.clamp(0.0, 1.0), window, cx);
                }
                if let Some(finish) = &finish {
                    finish(window, cx);
                }
            })
        };
        let (hand_focus, set) = (focus.clone(), tell.clone());
        div()
            .id(self.id)
            .role(Role::Slider)
            .aria_label(self.name)
            .aria_value(format!("{}%", (amount * 100.0).round()))
            .aria_numeric_value(amount as f64)
            .aria_min_numeric_value(0.0)
            .aria_max_numeric_value(1.0)
            .track_focus(&focus.tab_stop(true))
            .on_key_down(move |event, window, cx| {
                let to = match slider_key(&event.keystroke.key) {
                    Some(Key::By(n)) => value + n * 0.01,
                    Some(Key::Page(n)) => value + n * 0.1,
                    Some(Key::First) => 0.0,
                    Some(Key::Last) => 1.0,
                    None => return,
                };
                cx.stop_propagation();
                tell(to, window, cx);
            })
            .on_a11y_action(Action::SetValue, move |data, window, cx| {
                if let Some(ActionData::NumericValue(to)) = data {
                    let to = *to as f32;
                    set(if falls { 1.0 - to } else { to }, window, cx);
                }
            })
            .relative()
            .w_full()
            .h(px(40.0))
            .child(picture.absolute().inset_0())
            .child(slide.area(
                0.0,
                |_, _, _| true,
                move |hand, window, cx| {
                    match hand.step {
                        Step::Start => hand_focus.focus(window, cx),
                        Step::Move => {}
                        Step::End => {
                            if let Some(finish) = &finish {
                                finish(window, cx);
                            }
                            return;
                        }
                    }
                    let to = (hand.at.x / hand.width - CAP) / (1.0 - 2.0 * CAP);
                    if let Some(change) = &change {
                        change(&to.clamp(0.0, 1.0), window, cx);
                    }
                },
            ))
            .test_support()
            .refine_style(&self.style)
    }
}

/// A line around `bounds`, within them.
fn ring_of(bounds: Bounds<Pixels>, round: f32, line: f32, ink: Hsla) -> gpui_kit::PaintQuad {
    gpui_kit::quad(
        bounds,
        px(round),
        gpui_kit::transparent_black(),
        px(line),
        ink,
        gpui_kit::BorderStyle::default(),
    )
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn codes_are_read_and_written() {
        assert_eq!(parse_code(" #ff5757 ").map(to_argb), Some(0xFFFF5757));
        assert_eq!(parse_code("80FF5757").map(to_argb), Some(0x80FF5757));
        for wrong in ["", "#12345", "#GG0000", "+12345", "1234567"] {
            assert!(parse_code(wrong).is_none(), "{wrong}");
        }
        assert_eq!(code_of(argb(0xFF26CBFF)), "#26CBFF");
        assert_eq!(code_of(argb(0x1A000000)), "#1A000000");
    }

    #[test]
    fn a_colour_comes_back_from_its_hue() {
        for code in SWATCHES {
            let (h, s, v) = to_hsv(argb(code));
            assert_eq!(to_argb(hsv(h, s, v)), code, "{code:X}");
        }
        assert_eq!(to_argb(hsv(120.0, 1.0, 1.0)), 0xFF00FF00);
    }
}
