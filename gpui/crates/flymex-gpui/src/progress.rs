use std::rc::Rc;

use gpui_kit::{
    App, Bounds, ClickEvent, ElementId, Hsla, InteractiveElement, IntoElement, ParentElement,
    Pixels, RenderOnce, Role, SharedString, StatefulInteractiveElement, StyleRefinement, Styled,
    Window,
    base::{Button, StyledExt as _},
    div, fill, point,
    prelude::FluentBuilder,
    px, size,
};

use crate::{
    anim::{How, Motion, bezier, follow, lerp, ms, now, sub, turning},
    basics::{Click, medium, styled},
    glyph::{FlymeGlyph, drawing, paint_arc, paint_ring},
    theme::{FlymeTheme, argb, mix},
    touch::Touch,
};

/// Nothing of nothing is not a number, and counts as nothing here.
fn part(progress: f32) -> f32 {
    if progress.is_nan() {
        0.0
    } else {
        progress.clamp(0.0, 1.0)
    }
}

/// What a line or a ring of progress has not reached yet.
fn groove(dark: bool) -> Hsla {
    argb(if dark { 0x26FFFFFF } else { 0x26000000 })
}

fn tell<E: StatefulInteractiveElement + FluentBuilder>(
    el: E,
    progress: Option<f32>,
    name: Option<SharedString>,
) -> E {
    el.role(Role::ProgressIndicator)
        .when_some(name, |el, name| el.aria_label(name))
        .when_some(progress, |el, at| {
            el.aria_numeric_value(part(at) as f64)
                .aria_min_numeric_value(0.0)
                .aria_max_numeric_value(1.0)
        })
}

/// The turning ring of Flyme: a short arc that grows and shrinks on its way round, once in 1760 ms.
fn paint_turning(
    bounds: Bounds<Pixels>,
    line: f32,
    time: f32,
    ground: Option<Hsla>,
    ink: Hsla,
    window: &mut Window,
) {
    let t = time / 1760.0;
    let start = if t < 0.5 {
        -90.0 + 840.0 * t
    } else {
        330.0 + 600.0 * (t - 0.5)
    };
    let sweep = if t < 0.5 {
        -288.0 * t
    } else {
        -144.0 + 288.0 * (t - 0.5)
    };
    let radius = (f32::from(bounds.size.width.min(bounds.size.height)) - line) / 2.0;
    if let Some(ground) = ground {
        paint_ring(bounds.center(), radius, line, ground, window);
    }
    paint_arc(
        bounds.center(),
        radius,
        line,
        start,
        sweep,
        true,
        ink,
        window,
    );
}

/// LoadingView: the turning ring with a word below it, for a page that waits for its content.
#[derive(IntoElement)]
pub struct FlymeLoading {
    id: ElementId,
    text: Option<SharedString>,
    style: StyleRefinement,
}

impl FlymeLoading {
    pub fn new(id: impl Into<ElementId>) -> Self {
        Self {
            id: id.into(),
            text: None,
            style: StyleRefinement::default(),
        }
    }

    /// Other words than those of [`crate::FlymeTexts::loading`]. Empty ones leave only the ring.
    pub fn text(mut self, text: impl Into<SharedString>) -> Self {
        self.text = Some(text.into());
        self
    }
}

styled!(
    FlymeLoading,
    FlymeProgressBar,
    FlymeProgressRing,
    FlymeProgressButton
);

impl RenderOnce for FlymeLoading {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let words = self.text.unwrap_or_else(|| look.texts.loading.clone());
        let time = turning(sub(&self.id, "turn"), 1760, window, cx);
        let (soft, accent) = (look.tones.soft, look.colors.accent);
        tell(div().id(self.id), None, Some(look.texts.loading.clone()))
            .flex()
            .flex_col()
            .items_center()
            .gap(px(6.0))
            .child(
                drawing(move |bounds, window, _| {
                    paint_turning(bounds, 3.5, time, Some(soft), accent, window)
                })
                .size(px(26.0)),
            )
            .when(!words.is_empty(), |el| {
                el.child(medium(words, look.colors.secondary_text, 14.0, 19.0))
            })
            .refine_style(&self.style)
    }
}

/// Widget.Flyme.Light.ProgressBar.Horizontal: a thin line. The progress runs from 0 to 1. While it is not known, which is
/// `None`, the line fills up again and again.
#[derive(IntoElement)]
pub struct FlymeProgressBar {
    id: ElementId,
    progress: Option<f32>,
    label: Option<SharedString>,
    style: StyleRefinement,
}

impl FlymeProgressBar {
    pub fn new(id: impl Into<ElementId>, progress: impl Into<Option<f32>>) -> Self {
        Self {
            id: id.into(),
            progress: progress.into(),
            label: None,
            style: StyleRefinement::default(),
        }
    }

    /// What a screen reader calls it.
    pub fn label(mut self, label: impl Into<SharedString>) -> Self {
        self.label = Some(label.into());
        self
    }
}

impl RenderOnce for FlymeProgressBar {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let at = match self.progress {
            Some(at) => part(at),
            None => turning(sub(&self.id, "turn"), 3500, window, cx) / 3500.0,
        };
        tell(div().id(self.id), self.progress, self.label)
            .w_full()
            .h(px(2.4))
            .bg(groove(look.is_dark))
            .child(
                div()
                    .h_full()
                    .w(gpui_kit::relative(at))
                    .bg(look.colors.accent),
            )
            .refine_style(&self.style)
    }
}

/// CircleProgressBar: a ring that fills clockwise from the top. The progress runs from 0 to 1, and `None` lets it turn.
/// A text, for example the percentage, or an icon fits in the middle.
#[derive(IntoElement)]
pub struct FlymeProgressRing {
    id: ElementId,
    progress: Option<f32>,
    text: Option<SharedString>,
    icon: Option<FlymeGlyph>,
    line: f32,
    label: Option<SharedString>,
    style: StyleRefinement,
}

impl FlymeProgressRing {
    pub fn new(id: impl Into<ElementId>, progress: impl Into<Option<f32>>) -> Self {
        Self {
            id: id.into(),
            progress: progress.into(),
            text: None,
            icon: None,
            line: 3.0,
            label: None,
            style: StyleRefinement::default(),
        }
    }

    pub fn text(mut self, text: impl Into<SharedString>) -> Self {
        self.text = Some(text.into());
        self
    }

    pub fn icon(mut self, icon: FlymeGlyph) -> Self {
        self.icon = Some(icon);
        self
    }

    /// How thick the ring is.
    pub fn line(mut self, line: f32) -> Self {
        self.line = line;
        self
    }

    /// What a screen reader calls it.
    pub fn label(mut self, label: impl Into<SharedString>) -> Self {
        self.label = Some(label.into());
        self
    }
}

impl RenderOnce for FlymeProgressRing {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (accent, ground, line, progress) = (
            look.colors.accent,
            groove(look.is_dark),
            self.line,
            self.progress,
        );
        let time = match progress {
            Some(_) => 0.0,
            None => turning(sub(&self.id, "turn"), 1760, window, cx),
        };
        let filled = self.text.is_some() || self.icon.is_some();
        let picture = drawing(move |bounds, window, _| match progress {
            None => paint_turning(bounds, line, time, Some(ground), accent, window),
            Some(at) => {
                let radius = (f32::from(bounds.size.width.min(bounds.size.height)) - line) / 2.0;
                paint_ring(bounds.center(), radius, line, ground, window);
                paint_arc(
                    bounds.center(),
                    radius,
                    line,
                    -90.0,
                    360.0 * part(at),
                    false,
                    accent,
                    window,
                );
            }
        });
        let name = self.label.or_else(|| self.text.clone());
        tell(div().id(self.id), progress, name)
            .relative()
            .flex_none()
            .size(px(if filled { 56.0 } else { 26.0 }))
            .flex()
            .items_center()
            .justify_center()
            .child(picture.absolute().inset_0())
            .when_some(self.icon.filter(|_| self.text.is_none()), |el, icon| {
                el.child(icon.show(24.0, accent))
            })
            .when_some(self.text, |el, words| {
                el.child(medium(words, look.colors.primary_text, 14.0, 19.0).whitespace_nowrap())
            })
            .refine_style(&self.style)
    }
}

/// What a [`FlymeProgressButton`] stands at.
#[derive(Clone, Copy, Debug, Default, PartialEq, Eq)]
pub enum FlymeProgressState {
    #[default]
    Ready,
    Running,
    Done,
    Failed,
}

/// A button that shows how far its work has come. CircularProgressButton is a small capsule that shrinks to a ring while it is
/// running. InstallProgressBar, the [`FlymeProgressButton::wide`] one, spans its place, keeps its text and fills from the start.
/// A click counts in every state, so that it can stop the work or try again.
#[derive(IntoElement)]
pub struct FlymeProgressButton {
    id: ElementId,
    text: SharedString,
    state: FlymeProgressState,
    progress: Option<f32>,
    wide: bool,
    enabled: bool,
    style: StyleRefinement,
    on_click: Option<Click>,
}

impl FlymeProgressButton {
    pub fn new(
        id: impl Into<ElementId>,
        text: impl Into<SharedString>,
        state: FlymeProgressState,
    ) -> Self {
        Self {
            id: id.into(),
            text: text.into(),
            state,
            progress: None,
            wide: false,
            enabled: true,
            style: StyleRefinement::default(),
            on_click: None,
        }
    }

    /// From 0 to 1. While it is `None`, the ring turns and the wide button stays empty.
    pub fn progress(mut self, progress: impl Into<Option<f32>>) -> Self {
        self.progress = progress.into();
        self
    }

    pub fn wide(mut self) -> Self {
        self.wide = true;
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    pub fn on_click(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_click = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeProgressButton {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (c, tones, enabled) = (look.colors, look.tones, self.enabled);
        let running = self.state == FlymeProgressState::Running;
        let at = if running {
            self.progress.map_or(0.0, part)
        } else {
            0.0
        };
        // News may come faster than a curve would end, a spring only takes a new direction
        let fill_state = window.use_keyed_state(sub(&self.id, "fill"), cx, |_, _| Motion::at(at));
        let mut motion = fill_state.read(cx).clone();
        if at == 0.0 || at < motion.target() - 0.1 {
            // One that starts over does not run backwards
            motion.snap(at);
        } else {
            motion.go(
                at,
                How::Spring(1.0, if self.wide { 170.0 } else { 70.0 }),
                now(cx),
            );
        }
        let filled = motion.sample(window, cx);
        fill_state.update(cx, |state, _| *state = motion);
        let morph_how = |_| How::Curve(ms(240), bezier(0.2, 0.38, 0.1, 1.0));
        let failed = self.state == FlymeProgressState::Failed;
        let red = follow(
            sub(&self.id, "failed"),
            if failed { 1.0 } else { 0.0 },
            morph_how,
            window,
            cx,
        );
        let color = mix(c.accent, tones.error, red);
        let touch = Touch::new(&self.id, window, cx);
        let hold = touch.hold(window, cx);
        let s = 1.0 - 0.05 * hold;
        let on = self.on_click;
        let button = touch
            .wire(Button::new(self.id.clone()), enabled, false, cx)
            .track_focus(&touch.focus)
            .disabled(!enabled)
            .accessibility_label(self.text.clone())
            .when_some(on, |b, on| {
                b.on_click(move |e, window, cx| on(e, window, cx))
            })
            .when(running, |b| match self.progress {
                Some(at) => b.aria_value(format!("{}%", (part(at) * 100.0).round())),
                None => b.aria_value(look.texts.loading.clone()),
            })
            .relative();
        if self.wide {
            let glow = touch.glow(window, cx);
            let shown = if running { filled } else { 1.0 };
            let label = |ink: Hsla| {
                medium(self.text.clone(), ink, 16.0 * s, 22.0 * s)
                    .whitespace_nowrap()
                    .text_center()
            };
            // Both words lie in the same place, and each is cut where the fill ends
            let picture = {
                let ground = if enabled { color } else { tones.track };
                drawing(move |bounds, window, _| {
                    let small = size(bounds.size.width * s, bounds.size.height * s);
                    let all = Bounds::centered_at(bounds.center(), small);
                    window.paint_quad(fill(all, tones.track).corner_radii(px(12.0)));
                    if enabled && shown > 0.0 {
                        let cut =
                            Bounds::new(all.origin, size(all.size.width * shown, all.size.height));
                        window.with_content_mask(
                            Some(gpui_kit::ContentMask { bounds: cut }),
                            |window| {
                                window.paint_quad(fill(all, ground).corner_radii(px(12.0)));
                            },
                        );
                    }
                    if glow > 0.0 {
                        window.paint_quad(
                            fill(all, tones.pressed.opacity(glow)).corner_radii(px(12.0)),
                        );
                    }
                })
            };
            let wide = window
                .use_keyed_state(sub(&self.id, "wide"), cx, |_, _| {
                    Rc::new(std::cell::Cell::new(px(0.0)))
                })
                .read(cx)
                .clone();
            let width = wide.get();
            let measured = wide.clone();
            let full = (enabled && shown > 0.0).then(|| {
                div()
                    .absolute()
                    .left_0()
                    .top_0()
                    .bottom_0()
                    .w(gpui_kit::relative(shown))
                    .overflow_hidden()
                    .child(
                        div()
                            .absolute()
                            .left_0()
                            .top_0()
                            .bottom_0()
                            .w(width)
                            .flex()
                            .items_center()
                            .justify_center()
                            .child(label(tones.on_brand)),
                    )
            });
            let base = if !enabled {
                tones.off_text
            } else if shown >= 1.0 {
                color.opacity(0.0)
            } else {
                color
            };
            return button
                .w_full()
                .min_h(px(38.0))
                .px(px(16.0))
                .py(px(8.0))
                .child(picture.absolute().inset_0())
                .child(
                    drawing(move |bounds, window, _| {
                        if measured.replace(bounds.size.width) != bounds.size.width {
                            window.request_animation_frame();
                        }
                    })
                    .absolute()
                    .inset_0(),
                )
                .child(label(base))
                .children(full)
                .child(touch.ring(12.0, 2.0, c.accent))
                .refine_style(&self.style)
                .into_any_element();
        }
        let morph = follow(
            sub(&self.id, "morph"),
            if running { 1.0 } else { 0.0 },
            morph_how,
            window,
            cx,
        );
        // The button keeps its width and its last words while it is a ring
        let words = window.use_keyed_state(sub(&self.id, "words"), cx, |_, _| self.text.clone());
        if !running {
            words.update(cx, |words, _| *words = self.text.clone());
        }
        let words = words.read(cx).clone();
        let turns = running && morph >= 1.0 && self.progress.is_none();
        let time = if turns {
            turning(sub(&self.id, "turn"), 1760, window, cx)
        } else {
            0.0
        };
        let fade = 1.0 - 0.4 * hold;
        let picture = drawing(move |bounds, window, _| {
            let all = Bounds::centered_at(
                bounds.center(),
                size(bounds.size.width * s, bounds.size.height * s),
            );
            let width = lerp(
                all.size.width.into(),
                all.size.height.min(all.size.width).into(),
                morph,
            );
            let area = Bounds::centered_at(all.center(), size(px(width), all.size.height));
            let high = f32::from(all.size.height);
            let line = 3.0 * morph * s;
            if morph < 1.0 {
                let much = (1.0 - morph) * if enabled { 1.0 } else { 0.2 } * fade;
                window.paint_quad(fill(area, color.opacity(much)).corner_radii(px(high / 2.0)));
            }
            if line > 0.0 {
                window.paint_quad(gpui_kit::quad(
                    area,
                    px(high / 2.0),
                    gpui_kit::transparent_black(),
                    px(line),
                    tones.mark.opacity(fade),
                    gpui_kit::BorderStyle::default(),
                ));
            }
            if running && morph >= 1.0 {
                let ink = c.accent.opacity(fade);
                if turns {
                    let square = Bounds::centered_at(
                        point(all.center().x, all.center().y),
                        size(px(high), px(high)),
                    );
                    paint_turning(square, line, time, None, ink, window);
                } else {
                    paint_arc(
                        all.center(),
                        (high - line) / 2.0,
                        line,
                        -90.0,
                        360.0 * filled,
                        true,
                        ink,
                        window,
                    );
                }
            }
        });
        let ink = if enabled {
            tones.on_brand
        } else {
            tones.off_text
        };
        button
            .flex_none()
            .min_w(px(56.0))
            .min_h(px(26.0))
            .px(px(12.0))
            .py(px(4.0))
            .child(picture.absolute().inset_0())
            .child(
                medium(words, ink.opacity((1.0 - morph) * fade), 12.0 * s, 16.0)
                    .whitespace_nowrap(),
            )
            .child(touch.ring(13.0, 2.0, c.accent))
            .refine_style(&self.style)
            .into_any_element()
    }
}
