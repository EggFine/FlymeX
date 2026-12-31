use std::{cell::Cell, rc::Rc};

use gpui_kit::{
    AnyElement, App, Bounds, ClickEvent, Div, ElementId, InteractiveElement, IntoElement,
    ParentElement, RenderOnce, SharedString, StyleRefinement, Styled, Window,
    base::{Button, RadioGroup, StyledExt as _, Switch},
    div, point,
    prelude::FluentBuilder,
    px,
};

use crate::{
    FlymeChoiceSheet,
    anim::{How, Motion, now, sub},
    basics::{Change, Click, medium, parent, styled, text},
    glyph::{drawing, icons, paint_disc},
    slide::{Slide, Step},
    theme::{FlymeLook, FlymeTheme, mix},
    touch::{CARD_EDGE, Card, Touch, on_card},
};

/// Rows on one card. The next card or header follows after 16.
#[derive(IntoElement)]
pub struct FlymeGroup {
    style: StyleRefinement,
    children: Vec<AnyElement>,
    radio: Option<ElementId>,
}

impl Default for FlymeGroup {
    fn default() -> Self {
        Self::new()
    }
}

impl FlymeGroup {
    pub fn new() -> Self {
        Self {
            style: StyleRefinement::default(),
            children: Vec::new(),
            radio: None,
        }
    }

    /// For rows of which only one can be chosen, [`crate::FlymeRadioRow`]: the arrow keys go from one to the next.
    pub fn choice(mut self, id: impl Into<ElementId>) -> Self {
        self.radio = Some(id.into());
        self
    }
}

styled!(FlymeGroup);
parent!(FlymeGroup);

impl RenderOnce for FlymeGroup {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let card = Card {
            place: Rc::new(Cell::new(Bounds::default())),
            round: 10.0,
        };
        let rows = match self.radio {
            Some(id) => RadioGroup::new(id)
                .flex()
                .flex_col()
                .children(self.children)
                .into_any_element(),
            None => div()
                .flex()
                .flex_col()
                .children(self.children)
                .into_any_element(),
        };
        div()
            .w_full()
            .px(px(16.0))
            .pb(px(16.0))
            .child(on_card(
                Some(card),
                div()
                    .w_full()
                    .rounded(px(10.0))
                    .bg(look.colors.card_surface)
                    .py(px(CARD_EDGE))
                    .child(rows),
            ))
            .refine_style(&self.style)
    }
}

/// The header above a [`FlymeGroup`].
#[derive(IntoElement)]
pub struct FlymeSection {
    label: SharedString,
    style: StyleRefinement,
}

impl FlymeSection {
    pub fn new(label: impl Into<SharedString>) -> Self {
        Self {
            label: label.into(),
            style: StyleRefinement::default(),
        }
    }
}

styled!(FlymeSection);

impl RenderOnce for FlymeSection {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        medium(self.label, look.colors.secondary_text, 13.0, 18.0)
            .pl(px(32.0))
            .pr(px(20.0))
            .pt(px(18.0))
            .pb(px(8.0))
            .refine_style(&self.style)
    }
}

/// Title and summary of a row. One that is not `enabled` is pale, in both lines.
pub(crate) fn row_words(
    title: SharedString,
    summary: Option<SharedString>,
    enabled: bool,
    look: &FlymeLook,
) -> Div {
    let off = look.tones.hint;
    let c = &look.colors;
    div()
        .flex_1()
        .min_w_0()
        .child(medium(
            title,
            if enabled { c.primary_text } else { off },
            17.0,
            22.0,
        ))
        .when_some(summary.filter(|s| !s.trim().is_empty()), |el, summary| {
            el.child(text(
                summary,
                if enabled { c.secondary_text } else { off },
                14.0,
                20.0,
            ))
        })
}

/// A row with a switch. The whole row can be clicked, the switch itself can also be dragged. One that is not enabled is pale.
#[derive(IntoElement)]
pub struct FlymeToggle {
    id: ElementId,
    title: SharedString,
    summary: Option<SharedString>,
    checked: bool,
    enabled: bool,
    on_change: Option<Change<bool>>,
}

impl FlymeToggle {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            summary: None,
            checked: false,
            enabled: true,
            on_change: None,
        }
    }

    pub fn summary(mut self, summary: impl Into<SharedString>) -> Self {
        self.summary = Some(summary.into());
        self
    }

    pub fn checked(mut self, checked: bool) -> Self {
        self.checked = checked;
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    pub fn on_change(mut self, on: impl Fn(&bool, &mut Window, &mut App) + 'static) -> Self {
        self.on_change = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeToggle {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (checked, enabled) = (self.checked, self.enabled);
        let target = if checked { 1.0 } else { 0.0 };
        let touch = Touch::new(&self.id, window, cx);
        let slide = Slide::new(sub(&self.id, "slide"), window, cx).only_while(enabled, cx);
        let thumb = window.use_keyed_state(sub(&self.id, "thumb"), cx, |_, _| Motion::at(target));
        let mut motion = thumb.read(cx).clone();
        if !slide.active(cx) {
            let swing = How::Spring(if checked { 0.81 } else { 0.69 }, 570.0);
            motion.go(target, swing, now(cx));
        }
        let position = motion.sample(window, cx);
        thumb.update(cx, |thumb, _| *thumb = motion);

        let (c, tones) = (&look.colors, &look.tones);
        let quarter = |color: gpui_kit::Hsla| color.opacity(if enabled { 1.0 } else { 0.25 });
        // A quarter of the colour that is there, for the thumb only in the dark
        let track = quarter(mix(tones.mark, c.accent, position));
        let knob = if look.is_dark {
            quarter(tones.on_brand)
        } else {
            tones.on_brand
        };
        let on = self.on_change;

        let pull = enabled.then(|| {
            let (thumb, on) = (thumb.clone(), on.clone());
            let start = Cell::new(target);
            slide.area(
                3.0,
                |_, _, _| true,
                move |hand, window, cx| {
                    let place = ((hand.at.x - 11.0) / 18.0).clamp(0.0, 1.0);
                    match hand.step {
                        Step::Start => start.set(target),
                        Step::Move => thumb.update(cx, |thumb, _| thumb.snap(place)),
                        Step::End => {
                            let next = thumb.read(cx).target() > 0.5;
                            // At its end at once, only a click lets it swing. A change that is refused takes it back.
                            thumb.update(cx, |thumb, _| thumb.snap(if next { 1.0 } else { 0.0 }));
                            if next != checked
                                && let Some(on) = &on
                            {
                                on(&next, window, cx);
                            }
                        }
                    }
                },
            )
        });
        let switch = div()
            .relative()
            .flex_none()
            .w(px(40.0))
            .h(px(22.0))
            .child(
                drawing(move |bounds, window, _| {
                    window.paint_quad(gpui_kit::fill(bounds, track).corner_radii(px(11.0)));
                    let at = bounds.origin + point(px(11.0 + 18.0 * position), px(11.0));
                    paint_disc(at, 7.0, knob, window);
                })
                .size_full(),
            )
            .children(pull);

        touch
            .wire(Switch::new(self.id.clone()), enabled, true, cx)
            .track_focus(&touch.focus)
            .checked(checked)
            .disabled(!enabled)
            .accessibility_label(self.title.clone())
            .on_change(move |next, event, window, cx| {
                if !slide.took_click(event, cx)
                    && let Some(on) = &on
                {
                    on(&next, window, cx);
                }
            })
            .relative()
            .w_full()
            .flex()
            .items_center()
            .gap(px(14.0))
            .p(px(16.0))
            .child(touch.tone(&look, 0.0, window, cx))
            .child(row_words(self.title, self.summary, enabled, &look))
            .child(switch)
    }
}

/// A row that can be touched, or only shows something. All of them have the same measures.
#[allow(clippy::too_many_arguments)]
pub(crate) fn row(
    id: ElementId,
    title: SharedString,
    enabled: bool,
    on: Option<Click>,
    look: &FlymeLook,
    content: impl IntoIterator<Item = AnyElement>,
    window: &mut Window,
    cx: &mut App,
) -> AnyElement {
    let body = div()
        .w_full()
        .flex()
        .items_center()
        .gap(px(14.0))
        .children(content);
    let Some(on) = on else {
        return div()
            .id(id)
            .w_full()
            .p(px(16.0))
            .child(body)
            .into_any_element();
    };
    let touch = Touch::new(&id, window, cx);
    touch
        .wire(Button::new(id), enabled, true, cx)
        .track_focus(&touch.focus)
        .disabled(!enabled)
        .accessibility_label(title)
        .on_click(move |event, window, cx| on(event, window, cx))
        .relative()
        .w_full()
        .p(px(16.0))
        .child(touch.tone(look, 0.0, window, cx))
        .child(body)
        .into_any_element()
}

/// Leads on to something. The current value, where there is one, stands below the title.
#[derive(IntoElement)]
pub struct FlymeAction {
    id: ElementId,
    title: SharedString,
    summary: Option<SharedString>,
    trailing: Option<AnyElement>,
    enabled: bool,
    on_click: Option<Click>,
}

impl FlymeAction {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            summary: None,
            trailing: None,
            enabled: true,
            on_click: None,
        }
    }

    pub fn summary(mut self, summary: impl Into<SharedString>) -> Self {
        self.summary = Some(summary.into());
        self
    }

    /// Stands at the end in place of the arrow.
    pub fn trailing(mut self, content: impl IntoElement) -> Self {
        self.trailing = Some(content.into_any_element());
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    /// Without this the row only shows something, and has no arrow.
    pub fn on_click(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_click = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeAction {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let arrow = self
            .on_click
            .is_some()
            .then(|| FlymeArrow.into_any_element());
        let words = row_words(self.title.clone(), self.summary, self.enabled, &look);
        let content = [Some(words.into_any_element()), self.trailing.or(arrow)];
        row(
            self.id,
            self.title,
            self.enabled,
            self.on_click,
            &look,
            content.into_iter().flatten(),
            window,
            cx,
        )
    }
}

/// What a [`FlymeAction`] shows by itself, for one with other content of its own.
#[derive(IntoElement)]
pub struct FlymeArrow;

impl RenderOnce for FlymeArrow {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        icons::next().show(24.0, FlymeTheme::look(window, cx).tones.strong)
    }
}

/// A row that acts at once instead of leading on. It has no arrow and speaks in the accent.
#[derive(IntoElement)]
pub struct FlymeCommand {
    id: ElementId,
    title: SharedString,
    summary: Option<SharedString>,
    enabled: bool,
    on_click: Option<Click>,
}

impl FlymeCommand {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            summary: None,
            enabled: true,
            on_click: None,
        }
    }

    pub fn summary(mut self, summary: impl Into<SharedString>) -> Self {
        self.summary = Some(summary.into());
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

impl RenderOnce for FlymeCommand {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let c = &look.colors;
        let ink = if self.enabled {
            c.accent
        } else {
            c.accent.opacity(0.2)
        };
        let below = if self.enabled {
            c.secondary_text
        } else {
            look.tones.hint
        };
        let words = div()
            .flex_1()
            .min_w_0()
            .child(medium(self.title.clone(), ink, 17.0, 22.0))
            .when_some(
                self.summary.filter(|s| !s.trim().is_empty()),
                |el, summary| el.child(text(summary, below, 14.0, 20.0)),
            );
        let on = self.on_click.unwrap_or_else(|| Rc::new(|_, _, _| ()));
        row(
            self.id,
            self.title,
            self.enabled,
            Some(on),
            &look,
            [words.into_any_element()],
            window,
            cx,
        )
    }
}

/// One of several. The current value stands below the title, as on every list preference. A click opens a [`FlymeChoiceSheet`].
#[derive(IntoElement)]
pub struct FlymeChoice {
    id: ElementId,
    title: SharedString,
    options: Vec<SharedString>,
    selected: Option<usize>,
    shown: Option<SharedString>,
    again: bool,
    enabled: bool,
    on_select: Option<Change<usize>>,
}

impl FlymeChoice {
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        options: impl IntoIterator<Item = impl Into<SharedString>>,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            options: options.into_iter().map(Into::into).collect(),
            selected: None,
            shown: None,
            again: false,
            enabled: true,
            on_select: None,
        }
    }

    pub fn selected(mut self, index: usize) -> Self {
        self.selected = Some(index);
        self
    }

    /// Stands below the title in place of the chosen option.
    pub fn shown(mut self, shown: impl Into<SharedString>) -> Self {
        self.shown = Some(shown.into());
        self
    }

    /// A click on the option that is chosen already counts as well.
    pub fn again(mut self, again: bool) -> Self {
        self.again = again;
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    pub fn on_select(mut self, on: impl Fn(&usize, &mut Window, &mut App) + 'static) -> Self {
        self.on_select = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeChoice {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let open = window.use_keyed_state(sub(&self.id, "open"), cx, |_, _| false);
        let shown = self
            .shown
            .or_else(|| self.options.get(self.selected?).cloned());
        let content = [
            row_words(self.title.clone(), shown, self.enabled, &look).into_any_element(),
            icons::choice()
                .show(24.0, look.tones.strong)
                .into_any_element(),
        ];
        let sheet = FlymeChoiceSheet::new(sub(&self.id, "sheet"), self.title.clone(), self.options)
            .show(*open.read(cx))
            .selected(self.selected)
            .again(self.again)
            .on_dismiss({
                let open = open.clone();
                move |_, _, cx| {
                    open.update(cx, |open, cx| {
                        *open = false;
                        cx.notify()
                    })
                }
            })
            .when_some(self.on_select, |sheet, on| {
                sheet.on_select(move |i, window, cx| on(i, window, cx))
            });
        let click: Click = Rc::new(move |_, _, cx| {
            open.update(cx, |open, cx| {
                *open = true;
                cx.notify()
            })
        });
        div()
            .w_full()
            .child(row(
                self.id,
                self.title,
                self.enabled,
                Some(click),
                &look,
                content,
                window,
                cx,
            ))
            .child(sheet)
    }
}
