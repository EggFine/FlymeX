use std::rc::Rc;

use gpui_kit::{
    App, BorderStyle, ClickEvent, ElementId, Hsla, IntoElement, ParentElement, RenderOnce,
    SharedString, StyleRefinement, Styled, Window,
    base::{Button, StyledExt as _},
    fill,
    prelude::FluentBuilder,
    px, quad, relative, transparent_black,
};

use crate::{
    basics::{Click, medium, shrinking, styled},
    glyph::drawing,
    theme::{FlymeTheme, argb},
    touch::Touch,
};

/// How much a [`FlymeButton`] stands out.
#[derive(Clone, Copy, Debug, Default, PartialEq, Eq)]
pub enum FlymeButtonLook {
    /// Filled with the accent, for the main action.
    #[default]
    Filled,
    /// On a pale ground of the accent, for a second one beside it.
    Light,
    /// Only a line around it.
    Outline,
    /// Red on grey, for what removes something.
    Delete,
}

/// The ground of a button: a little smaller while it is held, with the tone of the press above it.
pub(crate) fn ground(
    hold: f32,
    round: f32,
    color: Hsla,
    tone: Hsla,
    line: Option<(f32, Hsla)>,
) -> impl IntoElement {
    drawing(move |bounds, window, _| {
        let less = bounds.size.map(|side| side * (0.025 * hold));
        let mut area = bounds;
        area.origin.x += less.width;
        area.origin.y += less.height;
        area.size.width -= less.width * 2.0;
        area.size.height -= less.height * 2.0;
        let round = px(round.min(f32::from(area.size.height) / 2.0));
        if color.a > 0.0 {
            window.paint_quad(fill(area, color).corner_radii(round));
        }
        if let Some((width, ink)) = line {
            window.paint_quad(quad(
                area,
                round,
                transparent_black(),
                px(width),
                ink,
                BorderStyle::Solid,
            ));
        }
        if tone.a > 0.0 {
            window.paint_quad(fill(area, tone).corner_radii(round));
        }
    })
    .absolute()
    .inset_0()
}

/// MzButton: as wide as its words, and a little smaller while it is held. A small one fits into a row.
#[derive(IntoElement)]
pub struct FlymeButton {
    id: ElementId,
    text: SharedString,
    look: FlymeButtonLook,
    small: bool,
    enabled: bool,
    style: StyleRefinement,
    on_click: Option<Click>,
}

impl FlymeButton {
    pub fn new(id: impl Into<ElementId>, text: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            text: text.into(),
            look: FlymeButtonLook::Filled,
            small: false,
            enabled: true,
            style: StyleRefinement::default(),
            on_click: None,
        }
    }

    pub fn look(mut self, look: FlymeButtonLook) -> Self {
        self.look = look;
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

    pub fn on_click(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_click = Some(Rc::new(on));
        self
    }
}

styled!(FlymeButton, FlymeFootButton, FlymePanelButton);

impl RenderOnce for FlymeButton {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (accent, tones) = (look.colors.accent, look.tones);
        let (enabled, small) = (self.enabled, self.small);
        let touch = Touch::new(&self.id, window, cx);
        let hold = touch.hold(window, cx);
        let glow = touch.glow(window, cx);
        let color = match self.look {
            FlymeButtonLook::Outline => transparent_black(),
            FlymeButtonLook::Delete => tones.track,
            _ if !enabled => tones.track,
            FlymeButtonLook::Light => tones.soft,
            FlymeButtonLook::Filled => accent,
        };
        let ink = match self.look {
            FlymeButtonLook::Delete => tones.error.opacity(if enabled { 1.0 } else { 0.2 }),
            _ if !enabled => tones.off_text,
            FlymeButtonLook::Filled => tones.on_brand,
            _ => accent,
        };
        let line = (self.look == FlymeButtonLook::Outline)
            .then_some((1.33, if enabled { accent } else { tones.track }));
        let round = if small { 20.0 } else { 12.0 };
        let (size, high) = if small { (13.0, 18.0) } else { (17.0, 23.0) };
        let words = self.text.clone();
        touch
            .wire(Button::new(self.id), enabled, false, cx)
            .track_focus(&touch.focus)
            .disabled(!enabled)
            .accessibility_label(self.text)
            .when_some(self.on_click, |b, on| {
                b.on_click(move |e, window, cx| on(e, window, cx))
            })
            .relative()
            .min_w(px(56.0))
            .min_h(px(if small { 26.0 } else { 48.0 }))
            .px(px(if small { 15.0 } else { 10.0 }))
            .py(px(if small { 4.0 } else { 12.0 }))
            .child(ground(
                hold,
                round,
                color,
                tones.pressed.opacity(glow),
                line,
            ))
            .child(touch.ring(round, 3.0, accent))
            .child(shrinking(hold, move |s| {
                medium(words.clone(), ink, size * s, high * s)
                    .text_center()
                    .when(small, |el| el.whitespace_nowrap())
            }))
            .refine_style(&self.style)
    }
}

/// The one main action of a page: a [`FlymeButton`] as wide as the page, up to 420.
#[derive(IntoElement)]
pub struct FlymeFootButton {
    id: ElementId,
    text: SharedString,
    enabled: bool,
    style: StyleRefinement,
    on_click: Option<Click>,
}

impl FlymeFootButton {
    pub fn new(id: impl Into<ElementId>, text: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            text: text.into(),
            enabled: true,
            style: StyleRefinement::default(),
            on_click: None,
        }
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

impl RenderOnce for FlymeFootButton {
    fn render(self, _: &mut Window, _: &mut App) -> impl IntoElement {
        FlymeButton::new(self.id, self.text)
            .enabled(self.enabled)
            .when_some(self.on_click, |b, on| {
                b.on_click(move |e, window, cx| on(e, window, cx))
            })
            .w_full()
            .max_w(px(420.0))
            .refine_style(&self.style)
    }
}

/// Dialog buttons carry their weight in the words. The fill stays a faint tone, also for the main one, which is `primary`.
#[derive(IntoElement)]
pub struct FlymePanelButton {
    id: ElementId,
    text: SharedString,
    primary: bool,
    destructive: bool,
    enabled: bool,
    style: StyleRefinement,
    on_click: Option<Click>,
}

impl FlymePanelButton {
    pub fn new(id: impl Into<ElementId>, text: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            text: text.into(),
            primary: false,
            destructive: false,
            enabled: true,
            style: StyleRefinement::default(),
            on_click: None,
        }
    }

    pub fn primary(mut self) -> Self {
        self.primary = true;
        self
    }

    pub fn destructive(mut self) -> Self {
        self.destructive = true;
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

impl RenderOnce for FlymePanelButton {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let accent = look.colors.accent;
        // Stays as bright in the dark, unlike the error tone
        let ink = if self.destructive {
            argb(0xFFFF0000)
        } else {
            accent
        };
        let color = if self.destructive {
            argb(0x08FF0000)
        } else if self.primary {
            accent.opacity(0.05)
        } else {
            look.tones.button
        };
        let ink = ink.opacity(if self.enabled { 1.0 } else { 0.25 });
        let touch = Touch::new(&self.id, window, cx);
        let hold = touch.hold(window, cx);
        let glow = touch.glow(window, cx);
        let words = self.text.clone();
        touch
            .wire(Button::new(self.id), self.enabled, false, cx)
            .track_focus(&touch.focus)
            .disabled(!self.enabled)
            .accessibility_label(self.text)
            .when_some(self.on_click, |b, on| {
                b.on_click(move |e, window, cx| on(e, window, cx))
            })
            .relative()
            .min_h(px(48.0))
            .px(px(18.0))
            .py(px(8.0))
            .child(ground(
                hold,
                8.0,
                color,
                look.tones.pressed.opacity(glow),
                None,
            ))
            .child(touch.ring(8.0, 2.0, accent))
            .child(shrinking(hold, move |s| {
                medium(words.clone(), ink, 17.0 * s, 22.0 * s).text_center()
            }))
            .refine_style(&self.style)
    }
}

/// Two buttons of the same width side by side.
pub(crate) fn half<E: Styled>(el: E) -> E {
    el.flex_1().flex_basis(relative(0.0)).min_w_0()
}
